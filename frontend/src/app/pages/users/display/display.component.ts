import { Component, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { UserService } from '@core/services/user/user.service';
import { FormComponent } from '@pages/users/form/form.component';

@Component({
  imports: [FormComponent],
  selector: 'app-display',
  styleUrl: './display.component.css',
  templateUrl: './display.component.html',
})
export class DisplayComponent {
  private readonly userService = inject(UserService);
  readonly user = toSignal(this.userService.getCurrentUser());
}
