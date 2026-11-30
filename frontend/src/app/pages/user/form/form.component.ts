import { Component, input } from '@angular/core';

@Component({
  imports: [],
  selector: 'app-form',
  styleUrl: './form.component.css',
  templateUrl: './form.component.html',
})
export class FormComponent {
    editable = input.required<boolean>()
}
