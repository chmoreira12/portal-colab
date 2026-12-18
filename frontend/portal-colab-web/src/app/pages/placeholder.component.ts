import { Component, inject } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
@Component({template:`<h1>{{title}}</h1><p>Funcionalidade em desenvolvimento.</p>`})
export class PlaceholderComponent {readonly title=inject(ActivatedRoute).snapshot.data['title'] as string;}
