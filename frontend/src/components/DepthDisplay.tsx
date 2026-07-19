import { useBoatStore } from '../store/boatStore';

export function DepthDisplay() {
  const depth = useBoatStore((state) => state.depth);

  const depthInFeet = depth !== null ? (depth * 3.28084).toFixed(1) : '--';
  const isShallow = depth !== null && depth < 3;

  return (
    <div className={`instrument ${isShallow ? 'alarm' : ''}`}>
      <div className="label">Depth</div>
      <div className="value">{depthInFeet}</div>
      <div className="unit">ft</div>
    </div>
  );
}
