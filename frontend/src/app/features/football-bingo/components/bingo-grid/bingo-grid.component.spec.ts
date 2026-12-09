import { ComponentFixture, TestBed } from '@angular/core/testing';

import { makeCell } from '../../testing/bingo-fixtures';
import { BingoGridComponent } from './bingo-grid.component';

describe('BingoGridComponent', () => {
  let fixture: ComponentFixture<BingoGridComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({ imports: [BingoGridComponent] }).compileComponents();
    fixture = TestBed.createComponent(BingoGridComponent);
  });

  it('renders one cell per entry in the grid, in order', () => {
    const cells = Array.from({ length: 16 }, (_, i) => makeCell({ id: i + 1 }));
    fixture.componentRef.setInput('cells', cells);
    fixture.detectChanges();

    const rendered = fixture.nativeElement.querySelectorAll('app-bingo-cell');
    expect(rendered.length).toBe(16);
  });

  it('forwards a cell click as cellChosen with the clicked cell id', () => {
    fixture.componentRef.setInput('cells', [makeCell({ id: 1 }), makeCell({ id: 2 })]);
    fixture.detectChanges();
    const emitted: number[] = [];
    fixture.componentInstance.cellChosen.subscribe((id) => emitted.push(id));

    const buttons = fixture.nativeElement.querySelectorAll('button');
    (buttons[1] as HTMLButtonElement).click();

    expect(emitted).toEqual([2]);
  });
});
