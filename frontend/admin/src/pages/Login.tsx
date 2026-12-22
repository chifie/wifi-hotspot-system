import { useMutation } from '@tanstack/react-query'
import { useState } from 'react'
import { login } from '../api'
import { Icon } from '../Icon'
import { riseIn, useMotion } from '../motion'
import { setToken } from '../session'
import { ThemeButton } from '../ThemeButton'
import { Button, Input, Problem } from '../ui'
import { Waves } from '../Waves'

export function Login() {
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [visible, setVisible] = useState(false)
  const form = useMotion<HTMLFormElement>(riseIn)
  const attempt = useMutation({
    mutationFn: () => login(username, password),
    onSuccess: ({ token }) => setToken(token),
  })

  return (
    <div className="grid min-h-dvh grid-rows-[auto_1fr] bg-surface lg:grid-cols-[1.1fr_1fr] lg:grid-rows-1">
      <div className="relative flex flex-col justify-between overflow-hidden bg-hero p-6 text-on-hero lg:p-12">
        <Waves className="-right-20 -bottom-12 w-56 opacity-45 lg:-right-20 lg:-bottom-16 lg:w-[34rem]" />
        <p className="relative text-xl font-extrabold tracking-tight">Wi-Fi Hotspot</p>
        <p className="relative mt-6 max-w-md text-2xl leading-tight font-extrabold text-balance lg:mb-auto lg:mt-24 lg:text-5xl">
          See who is online and who has paid.
        </p>
      </div>

      <main className="relative flex items-center justify-center px-5 py-10">
        <div className="absolute top-4 right-4">
          <ThemeButton />
        </div>
        <form
          ref={form}
          className="w-full max-w-sm space-y-5"
          onSubmit={(event) => {
            event.preventDefault()
            attempt.mutate()
          }}
        >
          <div>
            <h1 className="text-3xl font-extrabold tracking-tight">Log in</h1>
            <p className="mt-1 text-muted">For the owner of this hotspot.</p>
          </div>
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
            type={visible ? 'text' : 'password'}
            autoComplete="current-password"
            autoCapitalize="none"
            spellCheck={false}
            required
            maxLength={72}
            value={password}
            onChange={(event) => setPassword(event.target.value)}
            action={
              <button
                type="button"
                aria-label={visible ? 'Hide password' : 'Show password'}
                title={visible ? 'Hide password' : 'Show password'}
                onClick={() => setVisible(!visible)}
                className="grid size-11 place-items-center rounded-xl text-muted hover:text-ink"
              >
                <Icon name={visible ? 'eyeOff' : 'eye'} />
              </button>
            }
          />
          <Problem error={attempt.error} />
          <Button type="submit" wide disabled={attempt.isPending}>
            {attempt.isPending ? 'Logging in…' : 'Log in'}
          </Button>
        </form>
      </main>
    </div>
  )
}
