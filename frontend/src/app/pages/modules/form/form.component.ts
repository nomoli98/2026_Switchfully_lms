import { Component, input, linkedSignal, output } from '@angular/core';
import { form, FormField, maxLength, readonly, required } from '@angular/forms/signals';
import { CreateLearningModuleRequest } from '@core/dtos/requests/learningModules/create-learning-module.request';

const EMPTY_LEARNING_MODULE: CreateLearningModuleRequest = { name: '' };

@Component({
  imports: [FormField],
  selector: 'app-module-form',
  styleUrl: './form.component.css',
  templateUrl: './form.component.html',
})
export class FormComponent {
  protected method = input('Create new module');
  readonly initialValue = input<CreateLearningModuleRequest | null | undefined>(null);
  readonly editable = input(true);
  readonly loading = input(false);
  readonly submitLabel = input('Submit');

  readonly save = output<CreateLearningModuleRequest>();

  protected readonly model = linkedSignal<CreateLearningModuleRequest>(() => {
    this.editable();
    return { ...(this.initialValue() ?? EMPTY_LEARNING_MODULE) };
  });

  protected readonly learningModuleForm = form(this.model, (field) => {
    readonly(field, () => !this.editable());
    required(field.name, { message: 'Name is required' });
    maxLength(field.name, 100, { message: 'Learning module name is too long' });
  });

  protected onSubmit(event: Event) {
    event.preventDefault();
    if (!this.editable() || this.learningModuleForm().invalid()) return;
    this.save.emit(this.learningModuleForm().value());
  }

  reset() {
    this.model.set({ ...(this.initialValue() ?? EMPTY_LEARNING_MODULE) });
    this.learningModuleForm().reset();
  }
}
