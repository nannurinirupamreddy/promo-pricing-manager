import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { PricingService } from './pricing.service';

describe('PricingService', () => {
  let service: PricingService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(PricingService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('asks for prices on the chosen date', () => {
    service.products('2027-07-01').subscribe();
    const req = http.expectOne((r) => r.url === '/api/products');
    expect(req.request.method).toBe('GET');
    expect(req.request.params.get('date')).toBe('2027-07-01');
    req.flush([]);
  });

  it('posts a new promotion as JSON', () => {
    const promo = {
      productId: 1,
      name: 'Summer',
      type: 'PERCENT_OFF' as const,
      value: 15,
      startDate: '2027-06-01',
      endDate: '2027-06-30',
    };
    service.createPromotion(promo).subscribe();
    const req = http.expectOne('/api/promotions');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(promo);
    req.flush({ id: 9, productName: 'Coffee', ...promo });
  });

  it('deletes a promotion by id', () => {
    service.deletePromotion(7).subscribe();
    const req = http.expectOne('/api/promotions/7');
    expect(req.request.method).toBe('DELETE');
    req.flush(null);
  });
});
