import { ComponentFixture, TestBed } from '@angular/core/testing';

import { makeCell } from '../../testing/bingo-fixtures';
import { BingoCellComponent } from './bingo-cell.component';

describe('BingoCellComponent', () => {
  let fixture: ComponentFixture<BingoCellComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({ imports: [BingoCellComponent] }).compileComponents();
    fixture = TestBed.createComponent(BingoCellComponent);
  });

  function button(): HTMLButtonElement {
    return fixture.nativeElement.querySelector('button') as HTMLButtonElement;
  }

  it('renders the terse entity name and points for an unanswered cell', () => {
    fixture.componentRef.setInput('cell', makeCell({ entityName: 'Ghana', points: 20 }));
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Ghana');
    expect(fixture.nativeElement.textContent).toContain('20 pts');
    expect(button().className).toContain('cell--idle');
  });

  it('emits chosen with the cell id when clicked while unanswered and enabled', () => {
    fixture.componentRef.setInput('cell', makeCell({ id: 7 }));
    fixture.detectChanges();
    const emitted: number[] = [];
    fixture.componentInstance.chosen.subscribe((id) => emitted.push(id));

    button().click();

    expect(emitted).toEqual([7]);
  });

  it('does not emit when disabled', () => {
    fixture.componentRef.setInput('cell', makeCell({ id: 7 }));
    fixture.componentRef.setInput('disabled', true);
    fixture.detectChanges();
    const emitted: number[] = [];
    fixture.componentInstance.chosen.subscribe((id) => emitted.push(id));

    button().click();

    expect(emitted).toEqual([]);
  });

  it('shows the correct visual state and submitted player name for a correctly answered cell', () => {
    fixture.componentRef.setInput(
      'cell',
      makeCell({ answered: true, correct: true, submittedPlayerName: 'Victor Osimhen' })
    );
    fixture.detectChanges();

    expect(button().className).toContain('cell--correct');
    expect(fixture.nativeElement.textContent).toContain('Victor Osimhen');
  });

  it('never emits for an already-answered cell, even if not explicitly disabled', () => {
    fixture.componentRef.setInput('cell', makeCell({ id: 3, answered: true, correct: true }));
    fixture.detectChanges();
    const emitted: number[] = [];
    fixture.componentInstance.chosen.subscribe((id) => emitted.push(id));

    button().click();

    expect(emitted).toEqual([]);
  });
});
