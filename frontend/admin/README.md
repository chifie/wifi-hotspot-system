# Admin dashboard

For the owner only: sessions, devices, payments, packages and the router.

```bash
npm install
npm run dev     # http://localhost:5174/admin/
npm test
npm run lint
npm run build
```

The backend must be running on port 8080. The first account is created from `ADMIN_USERNAME` and `ADMIN_PASSWORD` when the backend starts.
The login lives in memory, so reloading the page or waiting 30 minutes means logging in again.

- `src/App.tsx` which address opens which page
- `src/pages/` one file per page
- `src/api.ts` every call to the backend
- `src/ui.tsx` buttons, tables, dialogs and badges
- `../shared/theme.css` the colours, shared with the portal
