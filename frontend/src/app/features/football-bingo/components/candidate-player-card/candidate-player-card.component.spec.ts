import { ComponentFixture, TestBed } from '@angular/core/testing';

import { makeCandidate } from '../../testing/bingo-fixtures';
import { CandidatePlayerCardComponent } from './candidate-player-card.component';

describe('CandidatePlayerCardComponent', () => {
  let fixture: ComponentFixture<CandidatePlayerCardComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({ imports: [CandidatePlayerCardComponent] }).compileComponents();
    fixture = TestBed.createComponent(CandidatePlayerCardComponent);
  });

  it('renders the candidate\'s name and remaining count', () => {
    fixture.componentRef.setInput(
      'candidate',
      makeCandidate({ displayName: 'Victor Osimhen', nationalityName: 'Nigeria', positionName: 'Striker', candidatesRemaining: 12 })
    );
    fixture.detectChanges();

    const text = fixture.nativeElement.textContent as string;
    expect(text).toContain('Victor Osimhen');
    expect(text).toContain('12');
  });

  it('never reveals which cell the candidate matches, nor their nationality or position', () => {
    fixture.componentRef.setInput(
      'candidate',
      makeCandidate({ nationalityName: 'Nigeria', positionName: 'Striker' })
    );
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('[data-cell-id]')).toBeNull();
    const text = fixture.nativeElement.textContent as string;
    expect(text).not.toContain('cellId');
    expect(text).not.toContain('Nigeria');
    expect(text).not.toContain('Striker');
  });

  it('emits "skip" without any other side effect when the skip button is clicked', () => {
    fixture.componentRef.setInput('candidate', makeCandidate());
    fixture.detectChanges();
    const skips: void[] = [];
    fixture.componentInstance.skip.subscribe(() => skips.push(undefined));

    const skipButton = fixture.nativeElement.querySelector('button') as HTMLButtonElement;
    skipButton.click();

    expect(skips.length).toBe(1);
  });

  it('disables skip while a request is in flight', () => {
    fixture.componentRef.setInput('candidate', makeCandidate());
    fixture.componentRef.setInput('loading', true);
    fixture.detectChanges();

    const skipButton = fixture.nativeElement.querySelector('button') as HTMLButtonElement;
    expect(skipButton.disabled).toBeTrue();
  });

  it('shows the exhausted message when no candidate is available and the pool is exhausted', () => {
    fixture.componentRef.setInput('candidate', null);
    fixture.componentRef.setInput('exhausted', true);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('No eligible players remain');
  });

  it('shows a loading message when no candidate is available yet and the pool is not exhausted', () => {
    fixture.componentRef.setInput('candidate', null);
    fixture.componentRef.setInput('exhausted', false);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Finding a player');
  });
});
