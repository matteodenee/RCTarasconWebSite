"use client";

import { useEffect, useRef, useState } from "react";

type Member = { memberId:string; firstName:string; lastName:string; birthDate:string|null; email:string|null; validationStatus:string; createdAt:string };
type Page = { items:Member[]; page:number; size:number; hasNext:boolean };
type Decision = "VERIFIED"|"REJECTED";
function errorMessage(status:number) {
  if(status===401 || status===403) return "Votre accès a expiré ou n’est plus autorisé. Reconnectez-vous.";
  if(status===409) return "Cette demande a déjà été traitée. Rechargez la liste.";
  if(status===404) return "Cette demande n’est plus disponible. Rechargez la liste.";
  return "La réponse n’a pas pu être confirmée. Rechargez la liste avant de réessayer.";
}
export function ValidationPanel() {
  const [allowed,setAllowed]=useState<boolean|null>(null);
  const [page,setPage]=useState(0);
  const [revision,setRevision]=useState(0);
  const [data,setData]=useState<Page|null>(null);
  const [selected,setSelected]=useState<Member|null>(null);
  const [decision,setDecision]=useState<Decision|null>(null);
  const [busy,setBusy]=useState(false);
  const [feedback,setFeedback]=useState<{error:boolean;text:string}|null>(null);
  const feedbackRef=useRef<HTMLParagraphElement>(null);
  const detailRef=useRef<HTMLHeadingElement>(null);
  const confirmRef=useRef<HTMLHeadingElement>(null);
  const requestId=useRef(0);
  const submitting=useRef(false);
  useEffect(()=>{
    const controller=new AbortController();
    fetch("/api/v1/auth/me",{credentials:"include",cache:"no-store",signal:controller.signal})
      .then(async r=>r.ok?await r.json():null)
      .then(account=>{ if(!controller.signal.aborted) setAllowed(Boolean(account?.roles?.some((r:string)=>r==="SECRETARY"||r==="DIRECTOR"))); })
      .catch(()=>{if(!controller.signal.aborted) setAllowed(false);});
    return ()=>{controller.abort();requestId.current++;};
  },[]);
  useEffect(()=>{
    if(!allowed) return;
    const controller=new AbortController();
    fetch(`/api/v1/members/validation-requests?page=${page}&size=20`,{credentials:"include",cache:"no-store",signal:controller.signal})
      .then(async r=>{if(!r.ok) throw new Error(errorMessage(r.status)); return r.json();})
      .then(result=>{if(!controller.signal.aborted) setData(result);})
      .catch(e=>{if(!controller.signal.aborted) setFeedback({error:true,text:e.message});});
    return ()=>controller.abort();
  },[allowed,page,revision]);
  useEffect(()=>{if(feedback) feedbackRef.current?.focus();},[feedback]);
  useEffect(()=>{if(decision) confirmRef.current?.focus(); else if(selected) detailRef.current?.focus();},[decision,selected]);

  function reload(nextPage=page) {
    requestId.current++; setSelected(null);setDecision(null);setData(null);setPage(nextPage);setRevision(r=>r+1);
  }
  async function inspect(id:string) {
    const current=++requestId.current;
    setBusy(true);setFeedback(null);setSelected(null);setDecision(null);
    try {
      const response=await fetch(`/api/v1/members/validation-requests/${id}`,{credentials:"include",cache:"no-store"});
      if(!response.ok) throw new Error(errorMessage(response.status));
      const member=await response.json();
      if(current===requestId.current) setSelected(member);
    } catch(e) {if(current===requestId.current) setFeedback({error:true,text:e instanceof Error?e.message:errorMessage(0)});}
    finally {if(current===requestId.current) setBusy(false);}
  }
  async function submit() {
    if(!selected || !decision || submitting.current) return;
    submitting.current=true;setBusy(true);setFeedback(null);
    const target=selected.memberId;
    try {
      const csrf=await fetch("/api/v1/auth/csrf",{credentials:"include",cache:"no-store"});
      if(!csrf.ok) throw new Error(errorMessage(csrf.status));
      const token=await csrf.json();
      const response=await fetch(`/api/v1/members/${target}/validation`,{method:"POST",credentials:"include",cache:"no-store",
        headers:{"Content-Type":"application/json",[token.headerName]:token.token},body:JSON.stringify({decision})});
      if(!response.ok) throw new Error(errorMessage(response.status));
      setFeedback({error:false,text:"Décision enregistrée."});reload(0);
    } catch(e) {setFeedback({error:true,text:e instanceof Error?e.message:errorMessage(0)});reload();}
    finally {submitting.current=false;setBusy(false);}
  }
  if(allowed===null) return <p role="status">Vérification de l’accès…</p>;
  if(!allowed) return <p role="alert">Cet espace est réservé au secrétariat et à la direction.</p>;
  return <div className="member-validation">
    {feedback && <p ref={feedbackRef} tabIndex={-1} role={feedback.error?"alert":"status"}>{feedback.text}</p>}
    <button type="button" disabled={busy} onClick={()=>reload()}>Recharger la liste</button>
    {!data ? <p role="status">Chargement…</p> : <>
      <p>Page {page+1}</p>
      {data.items.length===0 ? <p>Aucune demande en attente.</p> : <ul>{data.items.map(member=><li key={member.memberId}>
        <button type="button" disabled={busy||Boolean(decision)} onClick={()=>inspect(member.memberId)}>Examiner {member.firstName} {member.lastName}</button>
      </li>)}</ul>}
      <button type="button" disabled={busy||Boolean(decision)||page===0} onClick={()=>reload(page-1)}>Page précédente</button>
      <button type="button" disabled={busy||Boolean(decision)||!data.hasNext} onClick={()=>reload(page+1)}>Page suivante</button>
    </>}
    {selected && <section aria-labelledby="member-detail"><h2 id="member-detail" tabIndex={-1} ref={detailRef}>{selected.firstName} {selected.lastName}</h2>
      <dl><dt>Date de naissance</dt><dd>{selected.birthDate??"Non renseignée"}</dd><dt>Email de contact</dt><dd>{selected.email??"Non renseigné"}</dd><dt>Statut</dt><dd>{selected.validationStatus}</dd></dl>
      {selected.validationStatus!=="PENDING" ? <p>Cette demande a déjà été traitée.</p> : decision ? <>
        <h3 ref={confirmRef} tabIndex={-1}>Confirmer la décision</h3>
        <p>{decision==="VERIFIED"?"Valider":"Refuser"} la demande de {selected.firstName} {selected.lastName} ? Cette décision ne vérifie pas son email et ne crée aucun lien familial.</p>
        <button type="button" disabled={busy} onClick={submit}>Confirmer</button>
        <button type="button" disabled={busy} onClick={()=>setDecision(null)}>Annuler</button>
      </> : <><button type="button" disabled={busy} onClick={()=>setDecision("VERIFIED")}>Valider</button>
        <button type="button" disabled={busy} onClick={()=>setDecision("REJECTED")}>Refuser</button></>}
    </section>}
  </div>;
}
