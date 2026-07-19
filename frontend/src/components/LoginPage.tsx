import { useState, FormEvent } from 'react';
import { useAuth } from '../context/AuthContext';

export function LoginPage() {
  const { login, register, confirmRegistration } = useAuth();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmCode, setConfirmCode] = useState('');
  const [mode, setMode] = useState<'login' | 'register' | 'confirm'>('login');
  const [error, setError] = useState('');

  async function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setError('');

    try {
      if (mode === 'login') {
        await login(email, password);
      } else if (mode === 'register') {
        await register(email, password);
        setMode('confirm');
      } else {
        await confirmRegistration(email, confirmCode);
        await login(email, password);
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'An error occurred');
    }
  }

  return (
    <div className="login-page">
      <h1>Boat Dashboard</h1>
      
      <form onSubmit={handleSubmit}>
        {error && <div className="error">{error}</div>}

        <input
          type="email"
          placeholder="Email"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          required
        />

        {mode !== 'confirm' && (
          <input
            type="password"
            placeholder="Password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            required
          />
        )}

        {mode === 'confirm' && (
          <input
            type="text"
            placeholder="Confirmation code"
            value={confirmCode}
            onChange={(e) => setConfirmCode(e.target.value)}
            required
          />
        )}

        <button type="submit">
          {mode === 'login' ? 'Login' : mode === 'register' ? 'Register' : 'Confirm'}
        </button>
      </form>

      {mode === 'login' && (
        <button onClick={() => setMode('register')}>
          Need an account? Register
        </button>
      )}

      {mode === 'register' && (
        <button onClick={() => setMode('login')}>
          Have an account? Login
        </button>
      )}
    </div>
  );
}
