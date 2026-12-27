import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { afterEach, expect, test, vi } from "vitest";
import { ValidationPanel } from "./validation-panel";

afterEach(() => vi.unstubAllGlobals());
const member = { memberId: "a1000000-0000-4000-8000-000000000001", firstName: "Alice", lastName: "Martin", birthDate: "1987-04-12", email: "alice@example.org", validationStatus: "PENDING", createdAt: "2026-12-27T00:00:00Z" };
function api(roles=["SECRETARY"], status=204) {
  const fetcher=vi.fn(async (url:string, init?:RequestInit):Promise<{ok:boolean;status?:number;json?:()=>Promise<unknown>}> => {
    if(url.endsWith("/me")) return {ok:true,json:async()=>({roles})};
    if(url.endsWith("/csrf")) return {ok:true,json:async()=>({headerName:"X-XSRF-TOKEN",token:"token"})};
    if(init?.method==="POST") return {ok:status===204,status};
    if(url.includes("?")) return {ok:true,json:async()=>({items:[member],page:0,size:20,hasNext:false})};
    return {ok:true,json:async()=>member};
  });
  vi.stubGlobal("fetch",fetcher); return fetcher;
}
test("refuse l’accès aux utilisateurs ordinaires",async()=>{
  api(["USER"]); render(<ValidationPanel />);
  expect(await screen.findByText(/réservé au secrétariat/i)).toBeInTheDocument();
  expect(screen.queryByRole("button",{name:/examiner/i})).not.toBeInTheDocument();
});
test("demande confirmation puis transmet le bon membre avec CSRF",async()=>{
  const fetcher=api(); render(<ValidationPanel />);
  fireEvent.click(await screen.findByRole("button",{name:/examiner alice martin/i}));
  fireEvent.click(await screen.findByRole("button",{name:"Valider"}));
  expect(fetcher.mock.calls.some(([,init])=>init?.method==="POST")).toBe(false);
  fireEvent.click(screen.getByRole("button",{name:"Confirmer"}));
  expect(await screen.findByText(/Décision enregistrée/)).toBeInTheDocument();
  expect(fetcher).toHaveBeenCalledWith(`/api/v1/members/${member.memberId}/validation`,expect.objectContaining({method:"POST",body:JSON.stringify({decision:"VERIFIED"}),headers:expect.objectContaining({"X-XSRF-TOKEN":"token"})}));
});
test("annuler ne transmet aucune décision",async()=>{
  const fetcher=api(); render(<ValidationPanel />);
  fireEvent.click(await screen.findByRole("button",{name:/examiner alice martin/i}));
  fireEvent.click(await screen.findByRole("button",{name:"Refuser"}));
  fireEvent.click(screen.getByRole("button",{name:"Annuler"}));
  expect(fetcher.mock.calls.some(([,init])=>init?.method==="POST")).toBe(false);
});
test("affiche un conflit sans annoncer de succès",async()=>{
  api(["DIRECTOR"],409); render(<ValidationPanel />);
  fireEvent.click(await screen.findByRole("button",{name:/examiner alice martin/i}));
  fireEvent.click(await screen.findByRole("button",{name:"Valider"}));
  fireEvent.click(screen.getByRole("button",{name:"Confirmer"}));
  expect(await screen.findByRole("alert")).toHaveTextContent(/déjà.*traitée/i);
  expect(screen.queryByText(/Décision enregistrée/)).not.toBeInTheDocument();
});

test("pagine puis affiche la liste vide sans charger toutes les fiches",async()=>{
  const fetcher=api();
  fetcher.mockImplementation(async (url:string)=>({ok:true,json:async()=>url.endsWith("/me")?{roles:["SECRETARY"]}:{items:[],page:url.includes("page=1")?1:0,size:20,hasNext:!url.includes("page=1")}}));
  render(<ValidationPanel />);
  expect(await screen.findByText("Aucune demande en attente.")).toBeInTheDocument();
  fireEvent.click(screen.getByRole("button",{name:"Page suivante"}));
  await waitFor(()=>expect(fetcher).toHaveBeenCalledWith("/api/v1/members/validation-requests?page=1&size=20",expect.anything()));
  await waitFor(()=>expect(screen.getByRole("button",{name:"Page suivante"})).toBeDisabled());
});

test.each([403,500])("annonce une erreur %s sans succès ni répétition automatique",async(status)=>{
  const fetcher=api(["SECRETARY"],status);render(<ValidationPanel />);
  fireEvent.click(await screen.findByRole("button",{name:/examiner alice/i}));
  fireEvent.click(await screen.findByRole("button",{name:"Valider"}));
  fireEvent.click(screen.getByRole("button",{name:"Confirmer"}));
  expect(await screen.findByRole("alert")).toBeInTheDocument();
  expect(screen.queryByText("Décision enregistrée.")).not.toBeInTheDocument();
  expect(fetcher.mock.calls.filter(([,init])=>init?.method==="POST")).toHaveLength(1);
});

test("un double clic ne répète pas la mutation et une panne réseau ne crée pas de succès",async()=>{
  const fetcher=api();
  const normal=fetcher.getMockImplementation()!;
  let rejectPost:(reason:Error)=>void=()=>{};
  fetcher.mockImplementation((url,init)=>init?.method==="POST"?new Promise((_resolve,reject)=>{rejectPost=reject;}):normal(url,init));
  render(<ValidationPanel />);
  fireEvent.click(await screen.findByRole("button",{name:/examiner alice/i}));
  fireEvent.click(await screen.findByRole("button",{name:"Valider"}));
  const confirm=screen.getByRole("button",{name:"Confirmer"});
  fireEvent.click(confirm);fireEvent.click(confirm);
  await waitFor(()=>expect(fetcher.mock.calls.filter(([,init])=>init?.method==="POST")).toHaveLength(1));
  rejectPost(new Error("Réseau indisponible"));
  expect(await screen.findByRole("alert")).toHaveTextContent("Réseau indisponible");
  expect(screen.queryByText("Décision enregistrée.")).not.toBeInTheDocument();
});
