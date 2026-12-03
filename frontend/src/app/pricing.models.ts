export type DiscountType = 'PERCENT_OFF' | 'AMOUNT_OFF';

export interface PriceQuote {
  listPrice: number;
  finalPrice: number;
  discount: number;
  appliedPromotion: string | null;
  marginPercent: number;
  floorApplied: boolean;
}

export interface Product {
  id: number;
  sku: string;
  name: string;
  cost: number;
  quote: PriceQuote;
}

export interface Promotion {
  id: number;
  productId: number;
  productName: string;
  name: string;
  type: DiscountType;
  value: number;
  startDate: string;
  endDate: string;
}

export type NewPromotion = Omit<Promotion, 'id' | 'productName'>;

/** RFC 7807 problem body the API returns on errors. */
export interface ApiProblem {
  detail?: string;
  errors?: Record<string, string>;
}
