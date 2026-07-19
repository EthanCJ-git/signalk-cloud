import { SpeedDisplay } from './SpeedDisplay';
import { WindDisplay } from './WindDisplay';
import { BatteryDisplay } from './BatteryDisplay';
import { DepthDisplay } from './DepthDisplay';
import { ConnectionStatus } from './ConnectionStatus';

export function Dashboard() {
  return (
    <div className="dashboard">
      <ConnectionStatus />
      <div className="instruments">
        <SpeedDisplay />
        <WindDisplay />
        <BatteryDisplay />
        <DepthDisplay />
      </div>
    </div>
  );
}
