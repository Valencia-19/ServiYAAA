import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, forkJoin, map, of } from 'rxjs';

interface NominatimSearchItem {
  display_name: string;
  lat: string;
  lon: string;
  address?: {
    city?: string;
    town?: string;
    village?: string;
    state?: string;
    county?: string;
    suburb?: string;
  };
}

interface NominatimReverseItem {
  display_name: string;
  lat: string;
  lon: string;
  address?: {
    city?: string;
    town?: string;
    village?: string;
    state?: string;
    county?: string;
    suburb?: string;
  };
}

export interface LocationSuggestion {
  label: string;
  lat: number;
  lng: number;
  distrito?: string | null;
  provincia?: string | null;
  departamento?: string | null;
}

@Injectable({ providedIn: 'root' })
export class LocationSearchService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = 'https://nominatim.openstreetmap.org';

  searchAddress(query: string): Observable<LocationSuggestion[]> {
    const variants = this.buildQueryVariants(query);
    return forkJoin(variants.map((variant) => this.runSearch(variant))).pipe(
      map((resultSets) => resultSets.flat()),
      map((items) => this.deduplicate(items))
    );
  }

  reverseGeocode(lat: number, lng: number): Observable<LocationSuggestion> {
    const params = new HttpParams()
      .set('format', 'jsonv2')
      .set('lat', String(lat))
      .set('lon', String(lng))
      .set('addressdetails', '1');

    return this.http.get<NominatimReverseItem>(`${this.baseUrl}/reverse`, { params }).pipe(
      map((item) => this.toSuggestion(item))
    );
  }

  private toSuggestion(item: NominatimSearchItem | NominatimReverseItem): LocationSuggestion {
    return {
      label: item.display_name,
      lat: Number(item.lat),
      lng: Number(item.lon),
      distrito: item.address?.suburb ?? null,
      provincia: item.address?.city ?? item.address?.town ?? item.address?.village ?? item.address?.county ?? null,
      departamento: item.address?.state ?? null,
    };
  }

  private runSearch(query: string): Observable<LocationSuggestion[]> {
    const params = new HttpParams()
      .set('format', 'jsonv2')
      .set('limit', '5')
      .set('countrycodes', 'pe')
      .set('addressdetails', '1')
      .set('q', query);

    return this.http.get<NominatimSearchItem[]>(`${this.baseUrl}/search`, { params }).pipe(
      map((items) => items.map((item) => this.toSuggestion(item))),
      catchError(() => of([]))
    );
  }

  private buildQueryVariants(query: string): string[] {
    const normalized = query.replace(/[.,]/g, ' ').replace(/\s+/g, ' ').trim();
    const withoutNumber = normalized.replace(/\b\d+\b/g, ' ').replace(/\s+/g, ' ').trim();
    const withoutPrefix = withoutNumber
      .replace(/\b(jr|jrn|jiron|av|avenida|calle|psje|pasaje)\b/gi, ' ')
      .replace(/\s+/g, ' ')
      .trim();
    const variants = [
      normalized,
      `${normalized}, Peru`,
      `${withoutNumber}, Lima, Peru`,
      `${withoutNumber} Peru`,
      `${withoutPrefix}, Lima, Peru`,
      `${withoutPrefix} Peru`,
    ];
    return [...new Set(variants.filter((item) => item.length >= 3))];
  }

  private deduplicate(items: LocationSuggestion[]): LocationSuggestion[] {
    const seen = new Set<string>();
    return items.filter((item) => {
      const key = `${item.lat}|${item.lng}|${item.label}`;
      if (seen.has(key)) {
        return false;
      }
      seen.add(key);
      return true;
    });
  }
}
