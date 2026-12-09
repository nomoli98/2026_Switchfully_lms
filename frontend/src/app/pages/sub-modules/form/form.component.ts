import { Component, inject, input, linkedSignal, output } from '@angular/core';
import { form, FormField, maxLength, readonly, required } from '@angular/forms/signals';
import { CreateSubModuleRequest } from '@core/dtos/requests/subModules/create-sub-module.request';
import { toSignal } from '@angular/core/rxjs-interop';
import { LearningModulesService } from '@core/services/modules/learningModulesService';
import { LearningModuleResponse } from '@core/dtos/responses/learningModules/learning-module.response';

type SubModuleFormModel = { name: string; learningModuleId: string };
const EMPTY_SUB_MODULE: SubModuleFormModel = { name: '', learningModuleId: '' };
function toFormModel(value: CreateSubModuleRequest | null | undefined): SubModuleFormModel {
  return value
    ? { name: value.name, learningModuleId: String(value.learningModuleId) }
    : { ...EMPTY_SUB_MODULE };
}

@Component({
  imports: [FormField],
  selector: 'app-sub-module-form',
  styleUrl: './form.component.css',
  templateUrl: './form.component.html',
})
export class FormComponent {
  readonly method = input('Create new sub-module');
  readonly initialValue = input<CreateSubModuleRequest | null | undefined>(null);
  readonly editable = input(true);
  readonly loading = input(false);
  readonly editableModule = input<boolean>(true);
  readonly selectedModule = input<LearningModuleResponse>();
  readonly submitLabel = input('Submit');

  private readonly _learningModuleService = inject(LearningModulesService);

  readonly save = output<CreateSubModuleRequest>();

  readonly modules = toSignal(this._learningModuleService.getLearningModules());

  protected readonly model = linkedSignal<SubModuleFormModel>(() => {
    this.editable();
    return this.defaultModel();
  });

  protected readonly subModuleForm = form(this.model, (field) => {
    readonly(field, () => !this.editable());
    readonly(field.learningModuleId, () => !this.editableModule());
    required(field.name, { message: 'Name is required' });
    maxLength(field.name, 100, { message: 'Sub-module name is too long' });
    required(field.learningModuleId, { message: 'You need to select an option' });
  });

  protected onSubmit(event: Event) {
    event.preventDefault();
    if (!this.editable() || this.subModuleForm().invalid()) return;
    const { name, learningModuleId } = this.subModuleForm().value();
    if (!this.editableModule() && this.selectedModule()) {
      this.save.emit({ name, learningModuleId: Number(this.selectedModule()?.id) });
    } else {
      this.save.emit({ name, learningModuleId: Number(learningModuleId) });
    }
  }

  reset() {
    this.model.set(this.defaultModel());
    this.subModuleForm().reset();
  }

  private defaultModel(): SubModuleFormModel {
    const model = toFormModel(this.initialValue());
    const selectedModule = this.selectedModule();
    return selectedModule ? { ...model, learningModuleId: String(selectedModule.id) } : model;
  }
}
