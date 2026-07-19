import { useBoatStore } from '../store/boatStore';

export function SpeedDisplay() {
  // Only re-renders when speedOverGround changes
  const speed = useBoatStore((state) => state.speedOverGround);

  const speedInKnots = speed !== null ? (speed * 1.94384).toFixed(1) : '--';

  return (
    <div className="instrument">
      <div className="label">SOG</div>
      <div className="value">{speedInKnots}</div>
      <div className="unit">kts</div>
    </div>
  );
}
