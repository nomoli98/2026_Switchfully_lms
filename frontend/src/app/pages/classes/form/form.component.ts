import { Component, input, linkedSignal, output } from '@angular/core';
import { CreateClassRequest } from '@core/dtos/requests/classes/create-class.request';
import { form, FormField, maxLength, readonly, required, validate } from '@angular/forms/signals';

const EMPTY_CLASS: CreateClassRequest = { name: '', startDate: '', endDate: '' };

@Component({
  imports: [FormField],
  selector: 'app-class-form',
  styleUrl: './form.component.css',
  templateUrl: './form.component.html',
})
export class FormComponent {
  readonly method = input('Create new Class');
  readonly initialValue = input<CreateClassRequest | null | undefined>(null);
  readonly editable = input(true);
  readonly loading = input(false);
  readonly submitLabel = input('Submit');

  readonly save = output<CreateClassRequest>();

  protected readonly model = linkedSignal<CreateClassRequest>(() => {
    this.editable();
    return { ...(this.initialValue() ?? EMPTY_CLASS) };
  });

  protected readonly classForm = form(this.model, (field) => {
    readonly(field, () => !this.editable());

    required(field.name, { message: 'Name is required' });
    required(field.startDate, { message: 'Start date is required' });
    required(field.endDate, { message: 'End date is required' });
    maxLength(field.name, 100, { message: 'Class name is too long' });

    validate(field.startDate, ({ value }) => {
      const startDate = value();
      if (!startDate || startDate === this.initialValue()?.startDate) return null;
      const today = new Date().toISOString().slice(0, 10);
      return startDate < today
        ? { kind: 'invalidDate', message: 'Start date cannot be before today' }
        : null;
    });

    validate(field.endDate, ({ value, valueOf }) => {
      const endDate = value();
      const startDate = valueOf(field.startDate);
      if (!endDate || !startDate) return null;
      return new Date(endDate) <= new Date(startDate)
        ? { kind: 'invalidDate', message: 'End date cannot be before or the same as start date' }
        : null;
    });
  });

  protected onSubmit(event: Event) {
    event.preventDefault();
    if (!this.editable() || this.classForm().invalid()) return;
    this.save.emit(this.classForm().value());
  }

  reset() {
    this.model.set({ ...(this.initialValue() ?? EMPTY_CLASS) });
    this.classForm().reset();
  }
}
