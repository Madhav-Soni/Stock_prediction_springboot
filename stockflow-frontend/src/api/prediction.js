import { request } from './http';

const BASE = '/prediction-api';

export const predictionApi = {
  forecast: (token, productId) => request(
    BASE,
    `/api/prediction/products/${encodeURIComponent(productId)}/forecast`,
    { token }
  )
};

export function pickValue(object, aliases) {
  if (!object || typeof object !== 'object') return undefined;
  for (const alias of aliases) {
    if (object[alias] !== undefined && object[alias] !== null) return object[alias];
  }
  return undefined;
}
