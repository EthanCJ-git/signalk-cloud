import { create } from 'zustand';

interface SubscriptionState {
  tier: string | null;
  status: string | null;
  maxBoats: number;
  maxUsers: number;
  features: {
    historicalCharts: boolean;
    polarGeneration: boolean;
    alerts: boolean;
  };
  loading: boolean;
  fetch: () => Promise<void>;
}

export const useSubscriptionStore = create<SubscriptionState>((set) => ({
  tier: null,
  status: null,
  maxBoats: 1,
  maxUsers: 1,
  features: {
    historicalCharts: false,
    polarGeneration: false,
    alerts: false,
  },
  loading: true,

  fetch: async () => {
    const response = await fetch('/api/subscription');
    const data = await response.json();

    set({
      tier: data.tier,
      status: data.status,
      maxBoats: data.maxBoats,
      maxUsers: data.maxUsers,
      features: {
        historicalCharts: data.historicalCharts,
        polarGeneration: data.polarGeneration,
        alerts: data.alerts,
      },
      loading: false,
    });
  },
}));
