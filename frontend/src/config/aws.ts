export const awsConfig = {
  Auth: {
    Cognito: {
      userPoolId: 'us-east-1_XXXXX',
      userPoolClientId: 'YOUR_CLIENT_ID',
      identityPoolId: 'us-east-1:IDENTITY_POOL_ID',
    }
  },
  iot: {
    endpoint: 'wss://YOUR_IOT_ENDPOINT.iot.us-east-1.amazonaws.com/mqtt',
    region: 'us-east-1',
  }
};
