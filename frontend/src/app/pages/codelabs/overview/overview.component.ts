import { Component, signal } from '@angular/core';

@Component({
  imports: [],
  selector: 'app-overview',
  styleUrl: './overview.component.css',
  templateUrl: './overview.component.html',
})
export class OverviewComponent {
  codelabs = signal(['1', '2']);
  statuses = signal(['need help', 'done'])
}
