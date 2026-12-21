# Frontend

The shared uni-app pages live in `src/pages/<route>.vue` and are registered in
`src/pages.json`. Use the named helpers in `src/services/router.js` for in-app
navigation. Existing notification links ending in `/index` are normalized for
backward compatibility.

H5 uses history-mode URLs without hash fragments. Configure the production web
server to serve the H5 `index.html` for unknown application paths such as
`/pages/home`, while leaving API and static-asset requests to their normal
handlers. On wide H5 screens the app uses a left navigation rail and content
area; narrow H5 screens and mini-program builds keep the compact layout.
