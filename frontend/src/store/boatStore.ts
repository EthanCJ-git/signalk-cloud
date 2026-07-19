import { create } from 'zustand';
import { subscribeWithSelector } from 'zustand/middleware';

interface Position {
  latitude: number;
  longitude: number;
  timestamp: Date;
}

interface Wind {
  speed: number;
  angle: number;
  timestamp: Date;
}

interface BoatState {
  // Navigation
  position: Position | null;
  speedOverGround: number | null;
  heading: number | null;

  // Wind
  apparentWind: Wind | null;
  trueWind: Wind | null;

  // Electrical
  batteryVoltage: number | null;
  batteryStateOfCharge: number | null;

  // Environment
  depth: number | null;
  waterTemperature: number | null;

  // Connection status
  connected: boolean;
  lastUpdate: Date | null;

  // Actions
  updatePosition: (position: Position) => void;
  updateSpeedOverGround: (speed: number) => void;
  updateHeading: (heading: number) => void;
  updateApparentWind: (wind: Wind) => void;
  updateTrueWind: (wind: Wind) => void;
  updateBatteryVoltage: (voltage: number) => void;
  updateDepth: (depth: number) => void;
  setConnected: (connected: boolean) => void;
}

export const useBoatStore = create<BoatState>()(
  subscribeWithSelector((set) => ({
    // Initial state
    position: null,
    speedOverGround: null,
    heading: null,
    apparentWind: null,
    trueWind: null,
    batteryVoltage: null,
    batteryStateOfCharge: null,
    depth: null,
    waterTemperature: null,
    connected: false,
    lastUpdate: null,

    // Actions
    updatePosition: (position) =>
      set({ position, lastUpdate: new Date() }),

    updateSpeedOverGround: (speedOverGround) =>
      set({ speedOverGround, lastUpdate: new Date() }),

    updateHeading: (heading) =>
      set({ heading, lastUpdate: new Date() }),

    updateApparentWind: (apparentWind) =>
      set({ apparentWind, lastUpdate: new Date() }),

    updateTrueWind: (trueWind) =>
      set({ trueWind, lastUpdate: new Date() }),

    updateBatteryVoltage: (batteryVoltage) =>
      set({ batteryVoltage, lastUpdate: new Date() }),

    updateDepth: (depth) =>
      set({ depth, lastUpdate: new Date() }),

    setConnected: (connected) =>
      set({ connected }),
  }))
);
