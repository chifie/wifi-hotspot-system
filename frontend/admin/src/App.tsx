import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { useState } from 'react'
import { BrowserRouter, Navigate, Route, Routes } from 'react-router'
import { ApiError } from './api'
import { Layout } from './Layout'
import { Devices } from './pages/Devices'
import { Gateway } from './pages/Gateway'
import { Login } from './pages/Login'
import { Overview } from './pages/Overview'
import { Packages } from './pages/Packages'
import { Payments } from './pages/Payments'
import { Sessions } from './pages/Sessions'
import { useToken } from './session'

/** Retrying helps when the network fails, not when the server has said no. */
function newClient() {
  return new QueryClient({
    defaultOptions: {
      queries: { retry: (count, error) => count < 2 && !(error instanceof ApiError && error.status >= 400) },
    },
  })
}

/** Created again for every login, so nothing from the last login stays in memory. */
function Dashboard() {
  const [client] = useState(newClient)
  return (
    <QueryClientProvider client={client}>
      <Routes>
        <Route element={<Layout />}>
          <Route index element={<Overview />} />
          <Route path="sessions" element={<Sessions />} />
          <Route path="devices" element={<Devices />} />
          <Route path="payments" element={<Payments />} />
          <Route path="packages" element={<Packages />} />
          <Route path="gateway" element={<Gateway />} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Route>
      </Routes>
    </QueryClientProvider>
  )
}

function LoginPage() {
  const [client] = useState(newClient)
  return (
    <QueryClientProvider client={client}>
      <Login />
    </QueryClientProvider>
  )
}

export default function App() {
  const token = useToken()
  return (
    <BrowserRouter basename={import.meta.env.BASE_URL.replace(/\/$/, '')}>
      {token ? <Dashboard key={token} /> : <LoginPage />}
    </BrowserRouter>
  )
}
