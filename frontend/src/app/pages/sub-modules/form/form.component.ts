import { Component, input, signal } from '@angular/core';
import { FormField } from '@angular/forms/signals';

@Component({
  imports: [FormField],
  selector: 'app-form',
  styleUrl: './form.component.css',
  templateUrl: './form.component.html',
})
export class FormComponent {
  protected method = input('Create new sub-module');
  protected isLoading = signal(false);

  protected createForm: any;

  protected onSubmit($event: SubmitEvent) {}
}
