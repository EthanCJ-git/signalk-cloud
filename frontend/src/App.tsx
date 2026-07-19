import { useEffect, useRef } from 'react';
import { AuthProvider, useAuth } from './context/AuthContext';
import { createMqttService } from './services/mqttService';
import { Dashboard } from './components/Dashboard';
import { LoginPage } from './components/LoginPage';

function AppContent() {
  const { user, loading, getAwsCredentials } = useAuth();
  const mqttServiceRef = useRef<ReturnType<typeof createMqttService> | null>(null);

  useEffect(() => {
    if (user && !mqttServiceRef.current) {
      const service = createMqttService('my-boat', getAwsCredentials);
      mqttServiceRef.current = service;
      service.connect().catch(console.error);
    }

    return () => {
      mqttServiceRef.current?.disconnect();
      mqttServiceRef.current = null;
    };
  }, [user, getAwsCredentials]);

  if (loading) {
    return <div>Loading...</div>;
  }

  if (!user) {
    return <LoginPage />;
  }

  return <Dashboard />;
}

export function App() {
  return (
    <AuthProvider>
      <AppContent />
    </AuthProvider>
  );
}
