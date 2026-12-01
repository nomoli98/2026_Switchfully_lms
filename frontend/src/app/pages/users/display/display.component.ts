import { Component, signal } from '@angular/core';
import { FormComponent } from '@pages/users/form/form.component';

@Component({
  imports: [FormComponent],
  selector: 'app-display',
  styleUrl: './display.component.css',
  templateUrl: './display.component.html',
})
export class DisplayComponent {
  editableForm = signal(false);
}
