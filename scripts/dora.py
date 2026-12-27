#!/usr/bin/env python3
"""Indicateurs DORA calcules sur l'historique REEL des builds Jenkins.
Affiche un resume et genere un tableau de bord Grafana (dora.json)."""
import json
import os
import re
import subprocess
from datetime import datetime, timezone

JOBS = os.environ.get("JENKINS_JOBS", "/var/lib/jenkins/jobs")
RACINE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def commande(*args):
    r = subprocess.run(args, capture_output=True, text=True, errors="replace", cwd=RACINE)
    return r.stdout if r.returncode == 0 else ""


def builds(job):
    """Lit resultat, debut, duree et journal de chaque build termine."""
    dossier = f"{JOBS}/{job}/builds"
    numeros = sorted(int(n) for n in commande("sudo", "ls", dossier).split() if n.isdigit())
    for n in numeros:
        xml = commande("sudo", "cat", f"{dossier}/{n}/build.xml")

        def champ(nom):
            trouve = re.search(rf"^  <{nom}>(\w+)</{nom}>", xml, re.M)
            return trouve.group(1) if trouve else None

        debut, duree = champ("startTime") or champ("timestamp"), champ("duration")
        if champ("result") and debut and duree:
            yield {"n": n, "resultat": champ("result"), "fin": (int(debut) + int(duree)) / 1000,
                   "duree": int(duree) / 1000,
                   "journal": commande("sudo", "cat", f"{dossier}/{n}/log")}


def moyenne(valeurs):
    return sum(valeurs) / len(valeurs) if valeurs else None


def minutes(secondes):
    return "aucune donnee" if secondes is None else f"{secondes / 60:.0f} min"


termines = [b for b in builds("Pipeline-AppGestion") if b["resultat"] in ("SUCCESS", "FAILURE")]
echecs = [b for b in termines if b["resultat"] == "FAILURE"]
deploiements = [b for b in termines if b["resultat"] == "SUCCESS" and "en ligne :" in b["journal"]]

# Delai : du commit jusqu'a la mise en ligne
delais = []
for b in deploiements:
    commit = re.search(r"Checking out Revision ([0-9a-f]{40})", b["journal"])
    date = commande("git", "show", "-s", "--format=%ct", commit.group(1)).strip() if commit else ""
    if date:
        delais.append(b["fin"] - int(date))

# Reparations reelles faites par le job auto-remediation
reparations = [int(s) for b in builds("auto-remediation")
               for s in re.findall(r"Service retabli .* en (\d+) secondes", b["journal"])]

taux = f"{100 * len(echecs) / len(termines):.0f} %" if termines else "aucune donnee"
mttr = moyenne(reparations)
cartes = [
    ("Deploiements reussis", str(len(deploiements)), "Combien de versions mises en ligne ?"),
    ("Delai commit - production", minutes(moyenne(delais)), "Combien de temps pour livrer un changement ?"),
    ("Taux d'echec du pipeline", taux, f"{len(echecs)} echec(s) sur {len(termines)} builds termines"),
    ("Temps de reparation", f"{mttr:.0f} s" if mttr is not None else "aucune donnee",
     f"{len(reparations)} incident(s) repare(s) automatiquement"),
]
for titre, valeur, detail in cartes:
    print(f"{titre:<28} {valeur:<15} {detail}")

panneaux = [{
    "id": i + 1, "type": "text", "title": titre,
    "gridPos": {"x": 6 * i, "y": 0, "w": 6, "h": 6},
    "options": {"mode": "markdown", "content": f"# {valeur}\n\n{detail}"},
} for i, (titre, valeur, detail) in enumerate(cartes)]

lignes = ["| Build | Resultat | Duree | Mis en ligne |", "|---|---|---|---|"]
for b in termines:
    lignes.append(f"| #{b['n']} | {'✅' if b['resultat'] == 'SUCCESS' else '❌'} {b['resultat']} "
                  f"| {minutes(b['duree'])} | {'oui' if b in deploiements else 'non'} |")
date = datetime.now(timezone.utc).strftime("%d/%m/%Y")
panneaux.append({
    "id": 9, "type": "text", "title": "Historique des builds",
    "gridPos": {"x": 0, "y": 6, "w": 24, "h": 11},
    "options": {"mode": "markdown", "content": "\n".join(lignes)
                + f"\n\nGenere le {date} avec l'historique reel de Jenkins (builds annules exclus)."},
})
sortie = os.path.join(RACINE, "monitoring/grafana/dashboards/dora.json")
with open(sortie, "w", encoding="utf-8") as f:
    json.dump({"uid": "dora", "title": "AppGestion - Indicateurs DORA", "schemaVersion": 39,
               "editable": True, "time": {"from": "now-1h", "to": "now"}, "panels": panneaux},
              f, ensure_ascii=False, indent=2)
print("Tableau de bord ecrit : monitoring/grafana/dashboards/dora.json")
