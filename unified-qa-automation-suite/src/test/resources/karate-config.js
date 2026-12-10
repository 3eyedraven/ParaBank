function fn() {
  var env = karate.env || 'qa';
  var TestDataGenerator = Java.type('com.qa.common.TestDataGenerator');
  var config = {
    env: env,
    baseUrl: 'https://parabank.parasoft.com/parabank/services/bank',
    credentials: { username: 'john', password: 'demo' },
    jwtAuthUrl: 'https://dummyjson.com'
  };

  karate.configure('connectTimeout', 15000);
  karate.configure('readTimeout', 15000);
  karate.configure('headers', {
    Accept: 'application/json',
    'Content-Type': 'application/json',
    'X-Correlation-ID': TestDataGenerator.generateCorrelationId()
  });

  var session = karate.callSingle('classpath:features/api/common/parabank-auth.feature', config);
  config.customerId = session.customerId;
  config.primaryAccountId = session.primaryAccountId;

  return config;
}
