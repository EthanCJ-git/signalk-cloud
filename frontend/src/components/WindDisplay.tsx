import { useBoatStore } from '../store/boatStore';

export function WindDisplay() {
  // Subscribe to both apparent and true wind
  const apparentWind = useBoatStore((state) => state.apparentWind);
  const trueWind = useBoatStore((state) => state.trueWind);

  const formatSpeed = (metersPerSecond: number | null) =>
    metersPerSecond !== null ? (metersPerSecond * 1.94384).toFixed(1) : '--';

  const formatAngle = (radians: number | null) =>
    radians !== null ? Math.round((radians * 180) / Math.PI) : '--';

  return (
    <div className="instrument wind">
      <div className="wind-section">
        <div className="label">AWA / AWS</div>
        <div className="value">
          {formatAngle(apparentWind?.angle ?? null)}° / {formatSpeed(apparentWind?.speed ?? null)} kts
        </div>
      </div>
      <div className="wind-section">
        <div className="label">TWA / TWS</div>
        <div className="value">
          {formatAngle(trueWind?.angle ?? null)}° / {formatSpeed(trueWind?.speed ?? null)} kts
        </div>
      </div>
    </div>
  );
}
