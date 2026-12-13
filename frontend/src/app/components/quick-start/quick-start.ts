import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { QuickStartService } from '../../services/quick-start-service';

@Component({
  selector: 'app-quick-start',
  imports: [RouterLink],
  templateUrl: './quick-start.html',
  styleUrl: './quick-start.scss',
})
export class QuickStart {
  protected readonly quickStart = inject(QuickStartService);
}
