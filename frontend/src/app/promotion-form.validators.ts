import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';

/**
 * Client-side copies of the API's promotion rules, so users see problems before submitting.
 * The API checks the same rules again; this is only for faster feedback.
 */
export const promotionRules: ValidatorFn = (group: AbstractControl): ValidationErrors | null => {
  const { type, value, startDate, endDate } = group.value as {
    type: string;
    value: number | null;
    startDate: string;
    endDate: string;
  };
  const errors: ValidationErrors = {};
  if (type === 'PERCENT_OFF' && value != null && value > 100) {
    errors['percentTooHigh'] = true;
  }
  if (startDate && endDate && endDate < startDate) {
    errors['endBeforeStart'] = true;
  }
  return Object.keys(errors).length ? errors : null;
};
