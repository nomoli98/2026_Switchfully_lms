import { Component, input, signal } from '@angular/core';
import { form, FormField, required } from '@angular/forms/signals';

@Component({
  imports: [FormField],
  selector: 'app-codelab-form',
  styleUrl: './form.component.css',
  templateUrl: './form.component.html',
})
export class FormComponent {
  readonly method = input('Create new codelab');
  protected isLoading = signal(false);
  protected readonly model = signal({ name: '' });
  protected readonly createForm = form(this.model, (field) => {
    required(field.name, { message: 'Name is required' });
  });

  protected onSubmit($event: SubmitEvent) {}
}
