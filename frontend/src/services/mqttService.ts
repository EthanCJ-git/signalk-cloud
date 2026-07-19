import mqtt, { MqttClient } from 'mqtt';
import { useBoatStore } from '../store/boatStore';
import { awsConfig } from '../config/aws';

interface AwsCredentials {
  accessKeyId: string;
  secretAccessKey: string;
  sessionToken: string;
  expiration: Date;
}

type CredentialsProvider = () => Promise<AwsCredentials | null>;

class MqttService {
  private client: MqttClient | null = null;
  private boatId: string;
  private getCredentials: CredentialsProvider;
  private refreshTimer: NodeJS.Timeout | null = null;

  constructor(boatId: string, getCredentials: CredentialsProvider) {
    this.boatId = boatId;
    this.getCredentials = getCredentials;
  }

  async connect() {
    const credentials = await this.getCredentials();
    if (!credentials) {
      throw new Error('No AWS credentials available');
    }

    const url = this.buildSignedUrl(credentials);

    this.client = mqtt.connect(url, {
      reconnectPeriod: 5000,
      connectTimeout: 30000,
    });

    this.client.on('connect', () => {
      console.log('Connected to AWS IoT');
      useBoatStore.getState().setConnected(true);
      this.subscribe();
    });

    this.client.on('close', () => {
      useBoatStore.getState().setConnected(false);
    });

    this.client.on('error', (error) => {
      console.error('MQTT error:', error);
    });

    this.client.on('message', (topic, payload) => {
      this.handleMessage(topic, payload);
    });

    // Refresh connection before credentials expire
    this.scheduleCredentialRefresh(credentials.expiration);
  }

  private buildSignedUrl(credentials: AwsCredentials): string {
    const endpoint = awsConfig.iot.endpoint.replace('wss://', '').replace('/mqtt', '');
    const region = awsConfig.iot.region;
    const now = new Date();

    // Build canonical request components
    const dateStamp = now.toISOString().slice(0, 10).replace(/-/g, '');
    const amzDate = now.toISOString().replace(/[:-]|\.\d{3}/g, '');
    const credentialScope = `${dateStamp}/${region}/iotdevicegateway/aws4_request`;

    const canonicalQuerystring = [
      `X-Amz-Algorithm=AWS4-HMAC-SHA256`,
      `X-Amz-Credential=${encodeURIComponent(`${credentials.accessKeyId}/${credentialScope}`)}`,
      `X-Amz-Date=${amzDate}`,
      `X-Amz-SignedHeaders=host`,
      `X-Amz-Security-Token=${encodeURIComponent(credentials.sessionToken)}`,
    ].join('&');

    const canonicalRequest = [
      'GET',
      '/mqtt',
      canonicalQuerystring,
      `host:${endpoint}`,
      '',
      'host',
      'e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855', // empty payload hash
    ].join('\n');

    const stringToSign = [
      'AWS4-HMAC-SHA256',
      amzDate,
      credentialScope,
      this.sha256(canonicalRequest),
    ].join('\n');

    const signature = this.sign(credentials.secretAccessKey, dateStamp, region, stringToSign);

    return `wss://${endpoint}/mqtt?${canonicalQuerystring}&X-Amz-Signature=${signature}`;
  }

  private sha256(message: string): string {
    // Use Web Crypto API or a library like crypto-js
    // This is a simplified placeholder
    const crypto = require('crypto');
    return crypto.createHash('sha256').update(message).digest('hex');
  }

  private sign(secretKey: string, dateStamp: string, region: string, stringToSign: string): string {
    const crypto = require('crypto');
    
    const kDate = crypto.createHmac('sha256', `AWS4${secretKey}`).update(dateStamp).digest();
    const kRegion = crypto.createHmac('sha256', kDate).update(region).digest();
    const kService = crypto.createHmac('sha256', kRegion).update('iotdevicegateway').digest();
    const kSigning = crypto.createHmac('sha256', kService).update('aws4_request').digest();
    
    return crypto.createHmac('sha256', kSigning).update(stringToSign).digest('hex');
  }

  private subscribe() {
    if (!this.client) return;

    this.client.subscribe(`boats/${this.boatId}/live/#`, { qos: 1 }, (err) => {
      if (err) {
        console.error('Subscribe error:', err);
      } else {
        console.log(`Subscribed to boats/${this.boatId}/live/#`);
      }
    });
  }

  private handleMessage(topic: string, payload: Buffer) {
    const data = JSON.parse(payload.toString());
    const path = this.extractPath(topic);
    const store = useBoatStore.getState();

    switch (path) {
      case 'navigation/position':
        store.updatePosition({
          latitude: data.latitude,
          longitude: data.longitude,
          timestamp: new Date(data.timestamp),
        });
        break;
      case 'navigation/speedOverGround':
        store.updateSpeedOverGround(data.value);
        break;
      // ... other cases
    }
  }

  private extractPath(topic: string): string {
    const parts = topic.split('/');
    return parts.slice(3).join('/');
  }

  private scheduleCredentialRefresh(expiration: Date) {
    if (this.refreshTimer) {
      clearTimeout(this.refreshTimer);
    }

    // Refresh 5 minutes before expiration
    const refreshIn = expiration.getTime() - Date.now() - 5 * 60 * 1000;
    
    if (refreshIn > 0) {
      this.refreshTimer = setTimeout(() => this.reconnectWithNewCredentials(), refreshIn);
    }
  }

  private async reconnectWithNewCredentials() {
    console.log('Refreshing MQTT connection with new credentials');
    this.disconnect();
    await this.connect();
  }

  disconnect() {
    if (this.refreshTimer) {
      clearTimeout(this.refreshTimer);
    }
    this.client?.end();
    this.client = null;
  }
}

export function createMqttService(boatId: string, getCredentials: CredentialsProvider) {
  return new MqttService(boatId, getCredentials);
}
