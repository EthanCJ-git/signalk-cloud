import { useBoatStore } from '../store/boatStore';

export function ConnectionStatus() {
  const connected = useBoatStore((state) => state.connected);
  const lastUpdate = useBoatStore((state) => state.lastUpdate);

  return (
    <div className="connection-status">
      <span className={`indicator ${connected ? 'connected' : 'disconnected'}`} />
      <span>{connected ? 'Connected' : 'Disconnected'}</span>
      {lastUpdate && (
        <span className="last-update">
          Last update: {lastUpdate.toLocaleTimeString()}
        </span>
      )}
    </div>
  );
}
