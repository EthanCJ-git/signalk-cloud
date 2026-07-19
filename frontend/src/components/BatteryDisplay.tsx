import { useBoatStore } from '../store/boatStore';

export function BatteryDisplay() {
  const voltage = useBoatStore((state) => state.batteryVoltage);

  const getVoltageColor = (v: number | null) => {
    if (v === null) return 'gray';
    if (v < 12.0) return 'red';
    if (v < 12.4) return 'orange';
    return 'green';
  };

  return (
    <div className="instrument">
      <div className="label">House Battery</div>
      <div className="value" style={{ color: getVoltageColor(voltage) }}>
        {voltage?.toFixed(1) ?? '--'}
      </div>
      <div className="unit">V</div>
    </div>
  );
}
