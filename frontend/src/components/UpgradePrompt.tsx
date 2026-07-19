interface UpgradePromptProps {
  feature: string;
  description: string;
  requiredTier: string;
}

export function UpgradePrompt({ feature, description, requiredTier }: UpgradePromptProps) {
  const handleUpgrade = async () => {
    const response = await fetch('/api/subscription/checkout', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        tier: requiredTier,
        successUrl: window.location.href,
        cancelUrl: window.location.href,
      }),
    });

    const { checkoutUrl } = await response.json();
    window.location.href = checkoutUrl;
  };

  return (
    <div className="upgrade-prompt">
      <h3>{feature}</h3>
      <p>{description}</p>
      <p>Available on {requiredTier} plan and above</p>
      <button onClick={handleUpgrade}>Upgrade Now</button>
    </div>
  );
}
