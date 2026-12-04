import { Component } from '@angular/core';
import { FormComponent } from '@pages/courses/form/form.component';

@Component({
  imports: [FormComponent],
  selector: 'app-course-create',
  styleUrl: './create.component.css',
  templateUrl: './create.component.html',
})
export class CreateComponent {}
