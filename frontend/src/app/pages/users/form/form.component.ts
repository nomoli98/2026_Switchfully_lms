import { Component, effect, input, output, signal } from '@angular/core';
import {
  FormField,
  form,
  maxLength,
  readonly,
  required,
  submit,
  validate,
} from '@angular/forms/signals';
import { RouterLink } from '@angular/router';
import { UserResponse } from '@core/dtos/responses/users/user.response';
import { EDIT_CREDENTIALS_URL } from '@core/auth/auth';

interface ProfileFormModel {
  displayName: string;
}

@Component({
  imports: [FormField, RouterLink],
  selector: 'app-user-form',
  styleUrl: './form.component.css',
  templateUrl: './form.component.html',
})
export class FormComponent {
  readonly user = input.required<UserResponse>();
  readonly editable = input.required<boolean>();
  readonly saved = output<string>();
  readonly cancelled = output<void>();
  readonly EDIT_CREDENTIALS_URL = EDIT_CREDENTIALS_URL;

  private readonly model = signal<ProfileFormModel>({ displayName: '' });

  readonly profileForm = form(this.model, (path) => {
    required(path.displayName, { message: 'Display name is required.' });
    validate(path.displayName, ({ value }) =>
      value().trim() === '' ? { kind: 'blank', message: 'Display name is required.' } : undefined,
    );
    maxLength(path.displayName, 100, { message: 'Display name is 100 characters max.' });
    readonly(path.displayName, () => !this.editable());
  });

  constructor() {
    effect(() => this.model.set({ displayName: this.user().displayName }));
  }

  async save(event: Event): Promise<void> {
    event.preventDefault();
    await submit(this.profileForm, async () => {
      this.saved.emit(this.model().displayName.trim());
      return undefined;
    });
  }
}
