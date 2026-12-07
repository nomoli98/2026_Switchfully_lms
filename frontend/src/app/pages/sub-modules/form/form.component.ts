import { Component, input, signal } from '@angular/core';
import { form, FormField, required } from '@angular/forms/signals';

@Component({
  imports: [FormField],
  selector: 'app-sub-module-form',
  styleUrl: './form.component.css',
  templateUrl: './form.component.html',
})
export class FormComponent {
  protected method = input('Create new sub-module');
  protected isLoading = signal(false);

  protected readonly model = signal({ name: '' });
  protected readonly createForm = form(this.model, (field) => {
    required(field.name, { message: 'Name is required' });
  });
  protected onSubmit($event: SubmitEvent) {}
}
