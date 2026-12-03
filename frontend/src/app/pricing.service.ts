import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { NewPromotion, Product, Promotion } from './pricing.models';

/** Thin wrapper over the Spring Boot REST API. Paths are relative so the same build works behind any host. */
@Injectable({ providedIn: 'root' })
export class PricingService {
  private readonly http = inject(HttpClient);

  products(date: string): Observable<Product[]> {
    return this.http.get<Product[]>('/api/products', { params: new HttpParams().set('date', date) });
  }

  promotions(): Observable<Promotion[]> {
    return this.http.get<Promotion[]>('/api/promotions');
  }

  createPromotion(promotion: NewPromotion): Observable<Promotion> {
    return this.http.post<Promotion>('/api/promotions', promotion);
  }

  deletePromotion(id: number): Observable<void> {
    return this.http.delete<void>(`/api/promotions/${id}`);
  }

  settings(): Observable<{ minMarginPercent: number }> {
    return this.http.get<{ minMarginPercent: number }>('/api/settings');
  }
}
