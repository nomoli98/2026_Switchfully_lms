import { Component, input, signal } from '@angular/core';
import { FormField } from '@angular/forms/signals';

@Component({
  imports: [
    FormField
  ],
  selector: 'app-form',
  styleUrl: './form.component.css',
  templateUrl: './form.component.html',
})
export class FormComponent {
  readonly method = input('Create new codelab')
  protected isLoading = signal(false)
  protected createForm: any;

  protected onSubmit($event: SubmitEvent) {

  }

}
