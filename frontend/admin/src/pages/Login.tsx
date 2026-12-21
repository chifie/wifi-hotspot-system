import { useMutation } from '@tanstack/react-query'
import { useState } from 'react'
import { login } from '../api'
import { setToken } from '../session'
import { Button, Card, Input, Problem } from '../ui'

export function Login() {
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const attempt = useMutation({
    mutationFn: () => login(username, password),
    onSuccess: ({ token }) => setToken(token),
  })

  return (
    <main className="mx-auto flex min-h-dvh max-w-sm flex-col justify-center px-4">
      <Card className="p-6">
        <form
          className="space-y-4"
          onSubmit={(event) => {
            event.preventDefault()
            attempt.mutate()
          }}
        >
          <h1 className="text-2xl font-bold">Hotspot admin</h1>
          <Input
            label="Username"
            autoComplete="username"
            autoFocus
            required
            maxLength={50}
            value={username}
            onChange={(event) => setUsername(event.target.value)}
          />
          <Input
            label="Password"
            type="password"
            autoComplete="current-password"
            required
            maxLength={72}
            value={password}
            onChange={(event) => setPassword(event.target.value)}
          />
          <Problem error={attempt.error} />
          <Button type="submit" disabled={attempt.isPending}>
            {attempt.isPending ? 'Logging in…' : 'Log in'}
          </Button>
        </form>
      </Card>
    </main>
  )
}
