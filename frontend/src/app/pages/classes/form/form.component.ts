import { Component, signal } from '@angular/core';
import { CreateClassRequest } from '@core/dtos/requests/classes/create-class.request';
import { form, maxLength, required, validate } from '@angular/forms/signals';

@Component({
  imports: [],
  selector: 'app-form',
  styleUrl: './form.component.css',
  templateUrl: './form.component.html',
})
export class FormComponent {

  protected emptyForm = signal<CreateClassRequest>({
    name: '',
    startDate: '',
    endDate: ''
  })

  protected createForm = form(this.emptyForm, (field) => {
    required(field.name, { message: 'Name is required' });
    required(field.startDate, { message: 'Start date is required' });
    required(field.endDate, { message: 'End date is required' });

    maxLength(field.name, 100, { message: 'Class name is too long' });
    validate(field.startDate, ({ value }) => {
      if(!value()) return null;
      if(new Date(value()) < new Date()) {
        return {
          kind: 'invalidDate',
          message: 'Start date cannot be before today',
        };
      }
      return null;
    })
    validate(field.endDate, ({ value, valueOf }) => {
      const endDate = value();
      const startDate = valueOf(field.startDate);
      if(new Date(endDate) <= new Date(startDate)) {
        return {
          kind: 'invalidDate',
          message: 'End date cannot be before or the same as start date',
        };
      }
      return null;
    });
  })
}
