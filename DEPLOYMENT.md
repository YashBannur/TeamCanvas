# TeamCanvas deployment

The repository is configured for a Vite frontend on Vercel, a Java 21 backend on Render, and MySQL on Aiven.

## 1. Create the Aiven MySQL service

Create an Aiven for MySQL service and a database for TeamCanvas. Save the host, port, database name, username, and password from the service connection details. Do not commit credentials.

Use this JDBC URL for Render's `DB_URL`:

```text
jdbc:mysql://YOUR_AIVEN_HOST:YOUR_AIVEN_PORT/YOUR_DATABASE?sslmode=require&serverTimezone=UTC
```

The backend runs Flyway migrations at startup. Keep Aiven's TLS enabled.

## 2. Deploy the backend on Render

Push this repository to its connected GitHub repository, then in Render create a Blueprint from the repository root and select `render.yaml`. Render builds the backend from `backend/Dockerfile` and checks `/actuator/health`.

Provide these prompted environment values:

- `DB_URL`: JDBC URL above
- `DB_USERNAME`: Aiven username
- `DB_PASSWORD`: Aiven password
- `JWT_SECRET`: a randomly generated secret of at least 32 characters
- `CORS_ALLOWED_ORIGINS`: the exact Vercel frontend origin, for example `https://teamcanvas.vercel.app` (no trailing slash)

After the first successful deploy, copy the Render service URL (for example `https://teamcanvas-api.onrender.com`).

## 3. Deploy the frontend on Vercel

Import the same GitHub repository into Vercel and set the project Root Directory to `frontend`. Vercel detects Vite; use build command `npm run build` and output directory `dist` if it asks.

Set this Vercel environment variable for Production (and Preview if needed):

```text
VITE_API_URL=https://YOUR_RENDER_SERVICE.onrender.com
```

Do not add `/api` to this value; the frontend adds API paths itself. Redeploy after changing the variable.

## 4. Finish the CORS setting

Once Vercel assigns the production domain, ensure Render's `CORS_ALLOWED_ORIGINS` contains that exact origin. If you use a Vercel preview URL, add its exact origin too, separated by commas. Save and redeploy the backend after changing it.

The refresh cookie is configured for HTTPS and `SameSite=None` so browser requests from the Vercel frontend can send it to Render. Browser privacy settings may still block third-party cookies on the default `vercel.app` and `onrender.com` domains; using custom frontend and API subdomains under the same parent domain is the most reliable setup.

## Notes

- The Render Blueprint uses the free plan. A free web service can sleep while idle and may take time to wake; choose a paid plan in Render if you need always-on behavior.
- Do not put database credentials or the JWT secret in Vercel. They belong only in Render.
- Verify the backend at `https://YOUR_RENDER_SERVICE.onrender.com/actuator/health`, then open the Vercel URL and test login, refresh, and logout.
