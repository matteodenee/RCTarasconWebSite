import type { Metadata } from "next";
import { redirect } from "next/navigation";

export const metadata: Metadata = {
  title: "Espace membre",
  robots: { index: false, follow: false },
};

export default function MemberAreaPage() {
  redirect("/connexion");
}
