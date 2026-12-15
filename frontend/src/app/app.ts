import { Component } from '@angular/core';
import { MainLayout } from './layouts/main-layout/main-layout';

@Component({
  selector: 'app-root',
  imports: [MainLayout],
  styleUrl: './app.scss',
  templateUrl: './app.html',
})
export class App {}
