# Site de Takbiss Auto Clicker sur le VPS

Un conteneur nginx, derrière le **Traefik déjà en place** sur le VPS (le même que pour AgriPedia et les autres apps),
sert le dossier `site/` du dépôt. L'application n'a **pas d'API** (Internet sert seulement aux publicités AdMob et à l'achat Pro via Google Play).

| Adresse | Contenu |
|---|---|
| `https://autoclics.creationapp.academy/` | Page d'accueil |
| `https://autoclics.creationapp.academy/privacy` | Politique de confidentialité (EN, FR, AR), ouverte depuis l'app et déclarée sur Google Play |
| `https://autoclics.creationapp.academy/app-ads.txt` | Fichier AdMob (`google.com, pub-7488746561313974, DIRECT, f08c47fec0942fa0`) |

## 1. DNS

Dans la zone DNS de `creationapp.academy`, ajoutez :

| Type | Nom | Valeur |
|---|---|---|
| A | `autoclics` | IP du VPS (la même que `agripedia`) |

Vérifiez avec `ping autoclics.creationapp.academy` avant de lancer : Traefik en a besoin pour le certificat HTTPS.

## 2. Installer et lancer

```bash
cd /opt/apps
git clone https://github.com/aymenkssi/autoclics.git autoclics   # première fois
cd autoclics && git pull
cd deploy
cp .env.example .env                     # valeurs identiques aux autres apps
docker compose up -d
docker compose ps                        # le service "web" doit être "healthy"
curl https://autoclics.creationapp.academy/app-ads.txt
# google.com, pub-7488746561313974, DIRECT, f08c47fec0942fa0
```

Le projet Docker s'appelle `autoclics` et son routeur Traefik `autoclics` : aucun conflit avec les autres apps.

## 3. Mettre à jour le site

Les pages viennent directement du dossier `site/` : après un `git pull`, elles sont en ligne sans redémarrage.

## Dépannage

| Symptôme | Cause et solution |
|---|---|
| `curl` : *self-signed certificate* et `curl -k` renvoie `404 page not found` | Traefik ignore le conteneur : vérifier `docker compose ps` (il doit être `healthy`), sinon `docker inspect --format '{{json .State.Health}}' autoclics-web-1`. |
| `curl -k` fonctionne mais le certificat reste auto-signé | Certificat Let's Encrypt pas encore émis : vérifier le DNS, attendre une minute, `docker restart traefik`, lire `docker logs traefik`. |
