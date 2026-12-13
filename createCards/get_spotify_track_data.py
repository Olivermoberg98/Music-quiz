import os
import sys

import pandas as pd
import spotipy
from spotipy.oauth2 import SpotifyClientCredentials

# Spotify API credentials are read from environment variables (never commit them):
#   SPOTIPY_CLIENT_ID and SPOTIPY_CLIENT_SECRET
CLIENT_ID = os.getenv('SPOTIPY_CLIENT_ID')
CLIENT_SECRET = os.getenv('SPOTIPY_CLIENT_SECRET')
if not CLIENT_ID or not CLIENT_SECRET:
    sys.exit("Set the SPOTIPY_CLIENT_ID and SPOTIPY_CLIENT_SECRET environment variables first.")

# Set up Spotify API client
sp = spotipy.Spotify(auth_manager=SpotifyClientCredentials(client_id=CLIENT_ID, client_secret=CLIENT_SECRET))

def get_playlist_tracks(playlist_uri):
    # Fetch playlist tracks
    results = sp.playlist_tracks(playlist_uri)
    
    tracks = []
    while results:
        for item in results['items']:
            track = item['track']
            track_info = {
                'Artist': ', '.join(artist['name'] for artist in track['artists']),
                'Song Name': track['name'],
                'Album Release Year': track['album']['release_date'][:4],
                'URL': track['external_urls']['spotify']
            }
            tracks.append(track_info)
        
        # Fetch the next page of results
        results = sp.next(results) if results['next'] else None

        # # Check if there are more tracks to fetch
        # while results['next']:
        #     results = sp.next(results)
        #     tracks.extend(results['items'])
            
    return tracks

def save_to_excel(tracks, filename):
    # Create a DataFrame from the tracks
    df = pd.DataFrame(tracks)
    
    # Save DataFrame to Excel file
    df.to_excel(filename, index=False)

def fetch_and_save_spotify_data(playlist_url, output_file):
    tracks = get_playlist_tracks(playlist_url)
    save_to_excel(tracks, output_file)
    print(f"Saved {len(tracks)} tracks to {output_file}")

#if __name__ == '__main__':
    #fetch_and_save_spotify_data('https://open.spotify.com/playlist/6J8d6E84rS0go6ImsCfRcn?si=e18531110a164e69', 'Hitster_data_svenska_latar_v0.xlsx')
