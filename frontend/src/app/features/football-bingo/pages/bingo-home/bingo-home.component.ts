import { ChangeDetectionStrategy, Component, OnInit, inject } from '@angular/core';
import { Router } from '@angular/router';

import { BadgeComponent } from '../../../../shared/components/ui/badge/badge.component';
import { ButtonComponent } from '../../../../shared/components/ui/button/button.component';
import { CardComponent } from '../../../../shared/components/ui/card/card.component';
import { BingoGameStore } from '../../state/bingo-game.store';

@Component({
  selector: 'app-bingo-home',
  standalone: true,
  imports: [ButtonComponent, CardComponent, BadgeComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './bingo-home.component.html',
  styleUrl: './bingo-home.component.scss'
})
export class BingoHomeComponent implements OnInit {
  private readonly router = inject(Router);
  protected readonly store = inject(BingoGameStore);

  ngOnInit(): void {
    this.store.reset();
    void this.store.previewToday();
    void this.store.loadRecentHistory(3);
  }

  protected startGame(): void {
    void this.router.navigate(['/bingo', 'play']);
  }
}
