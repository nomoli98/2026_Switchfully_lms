import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { PROFILE_URL } from '@core/auth/auth';
import { ClassComponent } from '@pages/users/class/class.component';

@Component({
  imports: [ClassComponent, RouterLink],
  selector: 'app-user-change-class',
  templateUrl: './change-class.component.html',
})
export class ChangeClassComponent {
  readonly PROFILE_URL = PROFILE_URL;
}
