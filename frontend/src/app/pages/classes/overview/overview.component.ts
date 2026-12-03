import { Component, input } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { ClassSummaryResponse } from '@core/dtos/responses/classes/class-summary.response';

@Component({
  imports: [DatePipe, RouterLink],
  selector: 'app-class-overview',
  styleUrl: './overview.component.css',
  templateUrl: './overview.component.html',
})
export class ClassOverviewComponent {
  readonly classes = input<ClassSummaryResponse[]>([]);
  readonly heading = input('My classes');
  readonly emptyMessage = input('No class yet.');
  readonly compact = input(false);
}
