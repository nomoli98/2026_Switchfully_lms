import { Component, signal } from '@angular/core';
import { FormComponent } from '@pages/users/form/form.component';

@Component({
  imports: [FormComponent],
  selector: 'app-update',
  styleUrl: './edit.component.css',
  templateUrl: './edit.component.html',
})
export class EditComponent {
 editableForm = signal(true)
}
