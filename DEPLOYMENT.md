# Deploy with Netlify and Render

Netlify serves the static frontend. Render runs the Spring Boot API in the
included Docker container. The frontend calls `/coffee`; Netlify proxies that
request to the Render service, so the provider key stays on the server and the
browser does not need cross-origin access.

## Deploy

1. Push this repository to GitHub.
2. In Render, create a Blueprint from the repository using `render.yaml`.
   Create a Gemini API key in [Google AI Studio](https://aistudio.google.com/apikey)
   and provide it as `GEMINI_API_KEY`. Keep it in Render's secret environment
   variables; never commit it or put it in Netlify.
3. Confirm the API's Render URL is
   `https://brew-bloom-kgzk.onrender.com`. If Render assigns another URL,
   update the proxy destination in `netlify.toml` to that URL and push the
   change.
4. In Netlify, import the same repository. `netlify.toml` sets the publish
   directory to `src/main/resources/static`; no frontend build command is
   needed.
5. After both services deploy, open the Netlify site and test a coffee
   recommendation. The Render health probe is `/actuator/health`.

The Netlify proxy has a 26-second request timeout. Set provider spending
limits, and configure API rate limiting at the hosting layer before sharing
the public site to reduce quota abuse. Render free instances may sleep when
idle, so the first request can take longer or time out; use an always-on Render
plan for a production experience.
