import { Component, inject, input, linkedSignal, output } from '@angular/core';
import { form, FormField, maxLength, readonly, required } from '@angular/forms/signals';
import { CreateCodelabRequest } from '@core/dtos/requests/codelabs/create-codelab.request';
import { LearningModuleResponse } from '@core/dtos/responses/learningModules/learning-module.response';
import { SubModulesService } from '@core/services/subModules/sub-modules.service';
import { toSignal } from '@angular/core/rxjs-interop';

type CodelabFormModel = { name: string; subModuleId: string };
const EMPTY_CODELAB: CodelabFormModel = { name: '', subModuleId: '' };
function toFormModel(value: CreateCodelabRequest | null | undefined): CodelabFormModel {
  return value
    ? { name: value.name, subModuleId: String(value.subModuleId) }
    : { ...EMPTY_CODELAB };
}

@Component({
  imports: [FormField],
  selector: 'app-codelab-form',
  styleUrl: './form.component.css',
  templateUrl: './form.component.html',
})
export class FormComponent {
  readonly method = input('Create new codelab');
  readonly initialValue = input<CreateCodelabRequest | null | undefined>(null);
  readonly editable = input(true);
  readonly loading = input(false);
  readonly editableSubModule = input<boolean>(true);
  readonly selectedSubModule = input<LearningModuleResponse>();
  readonly submitLabel = input('Submit');

  private readonly _subModulesService = inject(SubModulesService);

  readonly save = output<CreateCodelabRequest>();

  readonly subModules = toSignal(this._subModulesService.getSubModules());

  protected readonly model = linkedSignal<CodelabFormModel>(() => {
    this.editable();
    return this.defaultModel();
  });

  protected readonly codelabForm = form(this.model, (field) => {
    readonly(field, () => !this.editable());
    readonly(field.subModuleId, () => !this.editableSubModule());
    required(field.name, { message: 'Name is required' });
    maxLength(field.name, 100, { message: 'Codelab name is too long' });
    required(field.subModuleId, { message: 'You need to select a sub-module' });
  });

  protected onSubmit(event: Event) {
    event.preventDefault();
    if (!this.editable() || this.codelabForm().invalid()) return;
    const { name, subModuleId } = this.codelabForm().value();
    if (!this.editableSubModule() && this.selectedSubModule()) {
      this.save.emit({ name, subModuleId: Number(this.selectedSubModule()?.id) });
    } else {
      this.save.emit({ name, subModuleId: Number(subModuleId) });
    }
  }

  reset() {
    this.model.set(this.defaultModel());
    this.codelabForm().reset();
  }

  private defaultModel(): CodelabFormModel {
    const model = toFormModel(this.initialValue());
    const selectedSubModule = this.selectedSubModule();
    return selectedSubModule ? { ...model, subModuleId: String(selectedSubModule.id) } : model;
  }
}
