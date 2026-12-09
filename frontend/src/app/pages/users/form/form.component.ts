import { Component, effect, inject, input, output, signal } from '@angular/core';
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
import { AuthService } from '@core/services/auth/auth.service';
import { ClassesService } from '@core/services/classes/classes.service';
import { toSignal } from '@angular/core/rxjs-interop';

interface ProfileFormModel {
  displayName: string;
}

interface currentClassFormModel {
  currentClassId: number;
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
  protected readonly auth = inject(AuthService);
  private readonly _classesService = inject(ClassesService);

  private readonly model = signal<ProfileFormModel>({ displayName: '' });
  private readonly classModel = signal<currentClassFormModel>({ currentClassId: 0 });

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

  readonly futureClasses = toSignal(this._classesService.getAllFutureClasses());
}
