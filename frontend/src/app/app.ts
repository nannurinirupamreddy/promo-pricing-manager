import { CurrencyPipe, DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { ApiProblem, NewPromotion, Product, Promotion } from './pricing.models';
import { PricingService } from './pricing.service';
import { promotionRules } from './promotion-form.validators';

function today(): string {
  const d = new Date();
  const local = new Date(d.getTime() - d.getTimezoneOffset() * 60_000);
  return local.toISOString().slice(0, 10);
}

@Component({
  selector: 'app-root',
  imports: [ReactiveFormsModule, CurrencyPipe, DecimalPipe],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App implements OnInit {
  private readonly api = inject(PricingService);
  private readonly fb = inject(FormBuilder);

  readonly priceDate = signal(today());
  readonly products = signal<Product[]>([]);
  readonly promotions = signal<Promotion[]>([]);
  readonly minMargin = signal<number | null>(null);
  readonly loading = signal(false);
  readonly loadError = signal<string | null>(null);
  readonly saveError = signal<string | null>(null);

  readonly form = this.fb.nonNullable.group(
    {
      productId: [0, [Validators.required, Validators.min(1)]],
      name: ['', [Validators.required, Validators.maxLength(80)]],
      type: ['PERCENT_OFF' as NewPromotion['type'], Validators.required],
      value: [10, [Validators.required, Validators.min(0.01)]],
      startDate: [today(), Validators.required],
      endDate: [today(), Validators.required],
    },
    { validators: promotionRules },
  );

  ngOnInit(): void {
    this.api.settings().subscribe({ next: (s) => this.minMargin.set(s.minMarginPercent), error: () => {} });
    this.refresh();
  }

  refresh(): void {
    this.loading.set(true);
    this.loadError.set(null);
    forkJoin({ products: this.api.products(this.priceDate()), promotions: this.api.promotions() }).subscribe({
      next: ({ products, promotions }) => {
        this.products.set(products);
        this.promotions.set(promotions);
        if (!this.form.controls.productId.value && products.length) {
          this.form.controls.productId.setValue(products[0].id);
        }
        this.loading.set(false);
      },
      error: () => {
        this.loadError.set('Could not load prices. Is the API running?');
        this.loading.set(false);
      },
    });
  }

  changeDate(value: string): void {
    if (value) {
      this.priceDate.set(value);
      this.refresh();
    }
  }

  addPromotion(): void {
    this.saveError.set(null);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    this.api.createPromotion({ ...v, productId: Number(v.productId), value: Number(v.value) }).subscribe({
      next: () => {
        this.form.controls.name.reset('');
        this.refresh();
      },
      error: (err: HttpErrorResponse) => this.saveError.set(this.describe(err)),
    });
  }

  removePromotion(id: number): void {
    this.api.deletePromotion(id).subscribe({ next: () => this.refresh() });
  }

  private describe(err: HttpErrorResponse): string {
    const problem = err.error as ApiProblem | null;
    if (problem?.errors) {
      return Object.values(problem.errors).join('; ');
    }
    return problem?.detail ?? 'Could not save the promotion.';
  }
}
