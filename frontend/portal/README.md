# Customer portal

The page a phone sees when it joins the Wi-Fi. Swahili first, light and dark mode.

```bash
npm install
npm run dev     # http://localhost:5173/?mac=02:00:00:00:00:01
npm test
npm run lint
npm run build   # keep the total under 150 KB gzipped
```

The backend must be running on port 8080. In real use the router adds `?mac=...`; during development type any MAC address yourself.
During development the waiting screen shows a demo box that approves or refuses the payment without real money. The built version does not have it.

- `src/App.tsx` decides which screen is open
- `src/screens/` one file per screen
- `src/api.ts` every call to the backend
- `src/text.ts` all words, in Swahili and English
- `../shared/theme.css` the colours, shared with the admin app
