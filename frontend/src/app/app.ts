import { Component, inject, signal } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { HeaderComponent } from '@pages/layout/header/header.component';
import { FooterComponent } from '@pages/layout/footer/footer.component';
import { ChatComponent } from '@pages/layout/chat/chat.component';
import { AuthService } from '@core/services/auth/auth.service';

@Component({
  imports: [RouterOutlet, HeaderComponent, FooterComponent, ChatComponent],
  providers: [],
  selector: 'app-root',
  styleUrl: './app.css',
  templateUrl: './app.html',
})
export class App {
  protected readonly auth = inject(AuthService);
  protected readonly title = signal('2026_Switchfully_final_project_lms_angular');
}
