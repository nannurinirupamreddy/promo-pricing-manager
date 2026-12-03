import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { App } from './app';
import { NewPromotion, Product, Promotion } from './pricing.models';
import { PricingService } from './pricing.service';

const products: Product[] = [
  {
    id: 1,
    sku: 'COF-001',
    name: 'Ground Coffee',
    cost: 4.2,
    quote: { listPrice: 8.99, finalPrice: 7.19, discount: 1.8, appliedPromotion: 'Weekend 20% off', marginPercent: 41.59, floorApplied: false },
  },
  {
    id: 2,
    sku: 'OAT-002',
    name: 'Rolled Oats',
    cost: 2.1,
    quote: { listPrice: 4.49, finalPrice: 2.34, discount: 2.15, appliedPromotion: 'Clearance 60% off', marginPercent: 10.26, floorApplied: true },
  },
];

const promotions: Promotion[] = [
  { id: 5, productId: 1, productName: 'Ground Coffee', name: 'Weekend 20% off', type: 'PERCENT_OFF', value: 20, startDate: '2027-07-01', endDate: '2027-07-03' },
];

class FakePricingService {
  created: NewPromotion[] = [];
  deleted: number[] = [];
  productCalls: string[] = [];
  createError: HttpErrorResponse | null = null;

  products(date: string) {
    this.productCalls.push(date);
    return of(products);
  }
  promotions() {
    return of(promotions);
  }
  settings() {
    return of({ minMarginPercent: 10 });
  }
  createPromotion(p: NewPromotion) {
    if (this.createError) {
      return throwError(() => this.createError);
    }
    this.created.push(p);
    return of({ ...p, id: 99, productName: 'Ground Coffee' });
  }
  deletePromotion(id: number) {
    this.deleted.push(id);
    return of(undefined);
  }
}

describe('App', () => {
  let api: FakePricingService;

  async function render() {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    return { fixture, el: fixture.nativeElement as HTMLElement, app: fixture.componentInstance };
  }

  beforeEach(async () => {
    api = new FakePricingService();
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [{ provide: PricingService, useValue: api }],
    }).compileComponents();
  });

  it('shows each product with its promotion price and margin', async () => {
    const { el } = await render();
    const rows = el.querySelectorAll('table[aria-label="Prices"] tbody tr');
    expect(rows.length).toBe(2);
    expect(rows[0].textContent).toContain('COF-001');
    expect(rows[0].textContent).toContain('$7.19');
    expect(rows[0].textContent).toContain('41.59%');
  });

  it('flags prices that hit the margin floor', async () => {
    const { el } = await render();
    const rows = el.querySelectorAll('table[aria-label="Prices"] tbody tr');
    expect(rows[0].querySelector('.badge')).toBeNull();
    expect(rows[1].querySelector('.badge')?.textContent).toContain('margin floor');
  });

  it('states the minimum margin rule', async () => {
    const { el } = await render();
    expect(el.querySelector('.sub')?.textContent).toContain('10%');
  });

  it('reloads prices when the date changes', async () => {
    const { fixture, app } = await render();
    app.changeDate('2027-12-24');
    await fixture.whenStable();
    expect(api.productCalls.at(-1)).toBe('2027-12-24');
  });

  it('blocks a percent discount over 100 before it reaches the API', async () => {
    const { fixture, el, app } = await render();
    app.form.patchValue({ name: 'Too much', type: 'PERCENT_OFF', value: 150 });
    await fixture.whenStable();
    expect(el.textContent).toContain("can't be more than 100");
    app.addPromotion();
    expect(api.created.length).toBe(0);
  });

  it('blocks a promotion that ends before it starts', async () => {
    const { fixture, el, app } = await render();
    app.form.patchValue({ name: 'Backwards', startDate: '2027-07-10', endDate: '2027-07-01' });
    await fixture.whenStable();
    expect(el.textContent).toContain("can't be before the start date");
    app.addPromotion();
    expect(api.created.length).toBe(0);
  });

  it('submits a valid promotion with numeric fields', async () => {
    const { app } = await render();
    app.form.patchValue({ productId: 1, name: 'Fall 15%', type: 'PERCENT_OFF', value: 15, startDate: '2027-09-01', endDate: '2027-09-30' });
    app.addPromotion();
    expect(api.created).toEqual([
      { productId: 1, name: 'Fall 15%', type: 'PERCENT_OFF', value: 15, startDate: '2027-09-01', endDate: '2027-09-30' },
    ]);
  });

  it("shows the API's field errors when saving fails", async () => {
    api.createError = new HttpErrorResponse({
      status: 400,
      error: { detail: 'Validation failed', errors: { value: 'an amount discount cannot exceed the list price' } },
    });
    const { fixture, el, app } = await render();
    app.form.patchValue({ productId: 1, name: 'Big', type: 'AMOUNT_OFF', value: 50 });
    app.addPromotion();
    await fixture.whenStable();
    expect(el.querySelector('[role="alert"]')?.textContent).toContain('cannot exceed the list price');
  });

  it('removes a promotion', async () => {
    const { fixture, el } = await render();
    (el.querySelector('table[aria-label="Promotions"] button') as HTMLButtonElement).click();
    await fixture.whenStable();
    expect(api.deleted).toEqual([5]);
  });
});
