# Deploy Zombie Hunt on a Linux server

The browser build is a static site. nginx serves it, and [CheerpJ](https://cheerpj.com) 5.0 runs the game jar in the player's browser. The server does not need Java after the image is built.

These commands assume Ubuntu with Git and the Docker Compose plugin. Docker Compose is already enough; the image build installs JDK 17 inside the build stage.

```bash
git clone https://github.com/evyatar100/Zombie-Hunt.git
cd Zombie-Hunt
docker compose -f web/docker-compose.yml up -d --build
```

Open `http://SERVER:8080/`. Replace `SERVER` with the machine's address.

The host port defaults to 8080. To use another port:

```bash
HOST_PORT=9090 docker compose -f web/docker-compose.yml up -d --build
```

Rebuild after pulling new commits:

```bash
git pull
docker compose -f web/docker-compose.yml up -d --build
```

Stop the site:

```bash
docker compose -f web/docker-compose.yml down
```

To assemble `web/` on the host without Docker (JDK 17 or newer):

```bash
./web/build-web.sh
```

Then serve the `web/` directory with any HTTP server that supports range requests. Opening `index.html` as a `file://` URL does not work.

CheerpJ's free license covers personal and non-commercial use, including this game. The page credits CheerpJ. Commercial hosting needs a license from Leaning Technologies.
