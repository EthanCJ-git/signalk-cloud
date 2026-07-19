import { useSubscriptionStore } from '../store/subscriptionStore';
import { UpgradePrompt } from './UpgradePrompt';

export function PolarChart({ boatId }: { boatId: string }) {
  const { features } = useSubscriptionStore();

  if (!features.polarGeneration) {
    return (
      <UpgradePrompt
        feature="Polar Charts"
        description="Generate performance polars from your sailing data"
        requiredTier="PRO"
      />
    );
  }

  return (
    <div className="polar-chart">
      {/* Actual chart implementation */}
    </div>
  );
}
